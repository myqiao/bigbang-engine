program Prei_28;

uses
  Forms,
  Rei_28 in 'REI_28.PAS' {Rei40_28};

{$R *.RES}

begin
  Application.Initialize;
  Application.CreateForm(TRei40_28, Rei40_28);
  Application.Run;
end.
