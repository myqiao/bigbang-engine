program Prei_34;

uses
  Forms,
  Rei_34 in 'REI_34.PAS' {Rei40_34};

{$R *.RES}

begin
  Application.Initialize;
  Application.CreateForm(TRei40_34, Rei40_34);
  Application.Run;
end.
