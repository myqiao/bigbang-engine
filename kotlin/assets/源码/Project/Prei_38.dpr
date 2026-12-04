program Prei_38;

uses
  Forms,
  Rei_38 in 'REI_38.PAS' {Rei40_38};

{$R *.RES}

begin
  Application.Initialize;
  Application.CreateForm(TRei40_38, Rei40_38);
  Application.Run;
end.
